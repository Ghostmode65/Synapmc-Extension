package com.synapmc;

import java.lang.reflect.*;
import java.util.*;
import java.util.function.IntSupplier;
import org.joml.Matrix3x2d;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector2d;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Hit tests native styled text in draw coordinates; callbacks are never run during a search. */
public final class DrawTextHits {
    private DrawTextHits() {}
    public record Hit(Runnable callback,double distance) {}

    public static Runnable at2D(Object draw,double x,double y,Object font) {
        return search(draw,x,y,font,Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    private static Runnable search(Object draw,double x,double y,Object font,Set<Object> ancestors) {
        if (draw==null || !visible(draw) || !ancestors.add(draw)) return null;
        try {
            List<Object> elements=elements(draw);
            for (int i=elements.size()-1;i>=0;i--) {
                Object element=elements.get(i);
                if (element instanceof ScrollElementAccess access) {
                    ScrollingFrame frame=access.synapmc$frame();
                    Object point=frame.contentAt(x,y);
                    if (point instanceof Vector2d local) {
                        Runnable callback=search(frame.getCanvas(),local.x,local.y,font,ancestors);
                        if (callback!=null) return callback;
                    }
                    continue;
                }
                Object nested=ScriptApiAccess.field(element,"draw2D");
                if (nested!=null) {
                    Matrix3x2d matrix=elementMatrix(element,true);
                    if (matrix==null) continue;
                    Vector2d local=matrix.invert().transformPosition(x,y,new Vector2d());
                    Runnable callback=search(nested,local.x,local.y,font,ancestors);
                    if (callback!=null) return callback;
                } else {
                    Object text=ScriptApiAccess.field(element,"text");
                    if (text==null) continue;
                    Matrix3x2d matrix=elementMatrix(element,false);
                    if (matrix==null) continue;
                    Vector2d local=matrix.invert().transformPosition(x,y,new Vector2d());
                    double width=number(ScriptApiAccess.call(element,new String[]{"getWidth"}),0);
                    double height=number(ScriptApiAccess.call(element,new String[]{"getHeight"}),9);
                    if (local.x<0 || local.y<0 || local.x>=width || local.y>=height) continue;
                    Runnable callback=callback(styleAt(font,text,local.x));
                    if (callback!=null) return callback;
                }
            }
            return null;
        } finally { ancestors.remove(draw); }
    }

    /** Native text draws at (x,y) after its matrix cancels that origin; nested draws do not cancel it. */
    public static Matrix3x2d elementMatrix(Object element,boolean nested) {
        double x=number(ScriptApiAccess.field(element,"x"),0),y=number(ScriptApiAccess.field(element,"y"),0);
        double scale=number(ScriptApiAccess.field(element,"scale"),1);
        double angle=Math.toRadians(number(ScriptApiAccess.field(element,"rotation"),0));
        if (!Double.isFinite(x+y+scale+angle) || scale<=0) return null;
        double width=dimension(element,"width","getWidth"),height=dimension(element,"height","getHeight");
        boolean center=Boolean.TRUE.equals(ScriptApiAccess.field(element,"rotateCenter"));
        Matrix3x2d matrix=new Matrix3x2d().translation(x,y).scale(scale);
        if (center) matrix.translate(width/2,height/2);
        matrix.rotate(angle);
        if (center) matrix.translate(-width/2,-height/2);
        return matrix;
    }

    public static Hit atSurface(Object surface,Vector3dc origin,Vector3dc direction,float delta,Object font) {
        if (!visible(surface)) return null;
        Matrix4f world=SurfaceTransforms.hitMatrix(surface,delta);
        HitPoint point=intersect(world,origin,direction,Boolean.TRUE.equals(ScriptApiAccess.field(surface,"renderBack")));
        if (point==null) return null;
        Runnable callback=at2D(surface,point.x,point.y,font);
        return callback==null ? null:new Hit(callback,point.distance);
    }

    public record HitPoint(double x,double y,double distance) {}
    public static HitPoint intersect(Matrix4fc world,Vector3dc origin,Vector3dc direction,boolean back) {
        Matrix4d inverse=new Matrix4d(world);
        double determinant=inverse.determinant();
        if (!Double.isFinite(determinant) || Math.abs(determinant)<1e-20) return null;
        inverse.invert();
        Vector3d local=inverse.transformPosition(new Vector3d(origin));
        Vector3d ray=inverse.transformDirection(new Vector3d(direction));
        if (!back && local.z<=0 || Math.abs(ray.z)<1e-12) return null;
        double distance=-local.z/ray.z;
        if (!Double.isFinite(distance) || distance<0) return null;
        double x=local.x+ray.x*distance,y=local.y+ray.y*distance;
        return Double.isFinite(x+y) ? new HitPoint(x,y,distance):null;
    }

    public static Runnable callback(Object style) {
        Object event=ScriptApiAccess.call(style,new String[]{"getClickEvent","method_10970"});
        Object callback=ScriptApiAccess.call(event,new String[]{"getEvent","event"});
        return callback instanceof Runnable runnable ? runnable:null;
    }

    /** Use visual glyph order so a click selects the exact styled span, including right-to-left text. */
    public static Object styleAt(Object font,Object text,double x) {
        Object handler=ScriptApiAccess.call(font,new String[]{"getTextHandler","method_27527","getSplitter"});
        Object ordered=ScriptApiAccess.call(text,new String[]{"getVisualOrderText","asOrderedText","method_30937"});
        if (ordered!=null) {
            Method nativeStyle=compatible(handler,new String[]{"getStyleAt","method_30876"},ordered,(int)x);
            if (nativeStyle!=null) return invoke(nativeStyle,handler,ordered,(int)x);
        }
        Method nativeStyle=compatible(handler,new String[]{"getStyleAt","method_27489"},text,(int)x);
        if (nativeStyle!=null) return invoke(nativeStyle,handler,text,(int)x);
        if (ordered==null || handler==null) return null;
        Object widths=ScriptApiAccess.field(handler,"widthProvider","widthRetriever","field_24216");
        if (widths==null) return null;
        for (Method visit:ordered.getClass().getMethods()) {
            if (visit.getParameterCount()!=1 || visit.getReturnType()!=boolean.class
                    || !Set.of("accept","method_30744").contains(visit.getName())) continue;
            Class<?> sink=visit.getParameterTypes()[0];
            if (!sink.isInterface()) continue;
            double[] cursor={0}; Object[] result={null};
            Object visitor=Proxy.newProxyInstance(sink.getClassLoader(),new Class<?>[]{sink},(proxy,method,args)-> {
                if (method.getParameterCount()!=3) return objectMethod(proxy,method,args);
                Object width=ScriptApiAccess.call(widths,new String[]{"getWidth","method_27516"},args[2],args[1]);
                double next=cursor[0]+number(width,0);
                if (x>=cursor[0] && x<next) { result[0]=args[1]; return false; }
                cursor[0]=next; return true;
            });
            invoke(visit,ordered,visitor);
            return result[0];
        }
        return null;
    }

    public static boolean visible(Object draw) {
        Object value=ScriptApiAccess.call(draw,new String[]{"isVisible"});
        if (value==null) value=ScriptApiAccess.field(draw,"visible");
        return !Boolean.FALSE.equals(value);
    }
    public static List<Object> elements(Object draw) {
        Object ordered=ScriptApiAccess.call(draw,new String[]{"getElementsByZIndex"});
        List<Object> result=new ArrayList<>();
        if (ordered instanceof Iterator<?> iterator) iterator.forEachRemaining(result::add);
        else {
            Object source=ScriptApiAccess.call(draw,new String[]{"getElements"});
            if (source==null) source=ScriptApiAccess.field(draw,"elements");
            if (source instanceof Collection<?> values) synchronized (values) { result.addAll(values); }
            result.sort(Comparator.comparingInt(DrawTextHits::zIndex));
        }
        return result;
    }
    public static int zIndex(Object element) {
        Object value=ScriptApiAccess.call(element,new String[]{"getZIndex"});
        return (int)number(value==null ? ScriptApiAccess.field(element,"zIndex"):value,0);
    }
    private static double dimension(Object element,String field,String method) {
        Object value=ScriptApiAccess.field(element,field);
        if (value instanceof IntSupplier supplier) return supplier.getAsInt();
        Object measured=ScriptApiAccess.call(element,new String[]{method});
        return number(measured==null ? value:measured,0);
    }
    private static double number(Object number,double fallback) { return number instanceof Number n ? n.doubleValue():fallback; }
    private static Object objectMethod(Object proxy,Method method,Object[] args) {
        return switch (method.getName()) {
            case "equals" -> proxy==args[0];
            case "hashCode" -> System.identityHashCode(proxy);
            case "toString" -> "Draw text glyph hit test";
            default -> throw new UnsupportedOperationException(method.toString());
        };
    }
    private static Method compatible(Object owner,String[] names,Object... args) {
        if (owner==null) return null;
        for (String name:names) for (Method method:owner.getClass().getMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount()!=args.length) continue;
            Class<?>[] types=method.getParameterTypes(); boolean compatible=true;
            for (int i=0;i<types.length;i++) if (!(types[i]==int.class && args[i] instanceof Integer) && !types[i].isInstance(args[i])) compatible=false;
            if (compatible) return method;
        }
        return null;
    }
    private static Object invoke(Method method,Object owner,Object... args) {
        try { method.setAccessible(true); return method.invoke(owner,args); }
        catch (InvocationTargetException error) { throw new IllegalStateException("Text style hit test failed",error.getCause()); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
    }
}
