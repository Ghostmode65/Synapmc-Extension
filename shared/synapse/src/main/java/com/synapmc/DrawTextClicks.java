package com.synapmc;

import java.lang.reflect.*;
import java.util.*;
import java.util.function.Supplier;
import org.joml.Quaternionfc;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3f;

/** Styled draw text input: either button for 2D text, right-click only for world surfaces. */
@SuppressWarnings("removal")
public final class DrawTextClicks {
    private record Press(long window,int button) {}
    private static final Set<Press> consumed=new HashSet<>();
    private DrawTextClicks() {}

    public static boolean mouse(Object mouse,long window,int button,int action,String core) {
        if (!KeybindButtons.activeWindow(window)) return false;
        try { return dispatch(window,button,action,()->pick(mouse,core,button)); }
        catch (VirtualMachineError | ThreadDeath fatal) { throw fatal; }
        catch (Throwable error) { SynapMcShared.error("[SynapMc] Draw text click failed: "+error); return false; }
    }

    public static boolean dispatch(long window,int button,int action,Supplier<Runnable> hitTest) {
        if (button!=0 && button!=1) return false;
        Press press=new Press(window,button);
        if (consumed.contains(press)) {
            if (action==0) consumed.remove(press);
            return true;
        }
        if (action!=1) return false;
        Runnable callback=hitTest.get();
        if (callback==null) return false;
        consumed.add(press);
        try { callback.run(); }
        catch (VirtualMachineError | ThreadDeath fatal) { throw fatal; }
        catch (Throwable error) { SynapMcShared.error("[SynapMc] Draw text callback failed: "+error); }
        return true;
    }

    private static Runnable pick(Object mouse,String core,int button) {
        Object client=ScriptApiAccess.client(),screen=ScriptApiAccess.screen();
        Object font=ScriptApiAccess.field(client,"font","textRenderer","field_1772");
        if (font==null) return null;
        Object window=ScriptApiAccess.call(client,new String[]{"getWindow","method_22683"});
        double width=number(ScriptApiAccess.call(window,new String[]{"getGuiScaledWidth","getScaledWidth","method_4486"}),0);
        double height=number(ScriptApiAccess.call(window,new String[]{"getGuiScaledHeight","getScaledHeight","method_4502"}),0);
        if (width<=0 || height<=0) return null;
        boolean grabbed=Boolean.TRUE.equals(ScriptApiAccess.call(mouse,new String[]{"isMouseGrabbed","isCursorLocked","method_1613"}));
        double x=width/2,y=height/2;
        if (!grabbed || screen!=null) {
            Object scaledX=ScriptApiAccess.call(mouse,new String[]{"getScaledXPos","method_68879"},window);
            Object scaledY=ScriptApiAccess.call(mouse,new String[]{"getScaledYPos","method_68883"},window);
            if (scaledX instanceof Number sx && scaledY instanceof Number sy) { x=sx.doubleValue(); y=sy.doubleValue(); }
            else {
                double pixelsX=number(ScriptApiAccess.call(window,new String[]{"getScreenWidth","getWidth","method_4480"}),0);
                double pixelsY=number(ScriptApiAccess.call(window,new String[]{"getScreenHeight","getHeight","method_4507"}),0);
                if (pixelsX<=0 || pixelsY<=0) return null;
                x=number(ScriptApiAccess.call(mouse,new String[]{"xpos","getX","method_1603"}),0)*width/pixelsX;
                y=number(ScriptApiAccess.call(mouse,new String[]{"ypos","getY","method_1604"}),0)*height/pixelsY;
            }
        }
        if (screen!=null) {
            Runnable callback=DrawTextHits.at2D(screen,x,y,font);
            if (callback!=null) return callback;
        }
        List<Object> overlays=registered(core,"overlays");
        overlays.sort(Comparator.comparingInt(DrawTextHits::zIndex));
        for (int i=overlays.size()-1;i>=0;i--) {
            Runnable callback=DrawTextHits.at2D(overlays.get(i),x,y,font);
            if (callback!=null) return callback;
        }
        // GUI mouse input belongs to the open screen; world surfaces use the gameplay crosshair.
        if (button!=1 || screen!=null || !grabbed) return null;
        Ray ray=cameraRay();
        if (ray==null) return null;
        Vector3d origin=ray.origin(),direction=ray.direction();
        float delta=tickDelta(client);
        DrawTextHits.Hit nearest=null;
        for (Object draw:registered(core,"renders")) {
            Object surfaces=ScriptApiAccess.call(draw,new String[]{"getDraw2Ds"});
            if (!(surfaces instanceof Collection<?> collection)) continue;
            for (Object surface:collection) {
                DrawTextHits.Hit hit=DrawTextHits.atSurface(surface,origin,direction,delta,font);
                if (hit==null || nearest!=null && hit.distance()>=nearest.distance()) continue;
                if (Boolean.TRUE.equals(ScriptApiAccess.field(surface,"cull")) && occluded(client,origin,direction,hit.distance())) continue;
                nearest=hit;
            }
        }
        return nearest==null ? null:nearest.callback();
    }

    record Ray(Vector3d origin,Vector3d direction) {}
    static Ray cameraRay() {
        Object client=ScriptApiAccess.client();
        Object renderer=ScriptApiAccess.field(client,"gameRenderer","field_1773");
        Object camera=ScriptApiAccess.call(renderer,new String[]{"mainCamera","getMainCamera","getCamera","method_19418"});
        Object cameraPosition=ScriptApiAccess.call(camera,new String[]{"position","getPosition","getPos","method_19326"});
        Object orientation=ScriptApiAccess.call(camera,new String[]{"rotation","getRotation","method_23767"});
        if (cameraPosition==null || !(orientation instanceof Quaternionfc rotation)) return null;
        return new Ray(position(cameraPosition),new Vector3d(rotation.transform(new Vector3f(0,0,-1))).normalize());
    }

    public static boolean occluded(Object client,Vector3dc origin,Vector3dc direction,double distance) {
        Object world=ScriptApiAccess.field(client,"level","world","field_1687");
        Object player=ScriptApiAccess.field(client,"player","field_1724");
        if (world==null || player==null) return true;
        for (String name:new String[]{"net.minecraft.world.level.ClipContext","net.minecraft.class_3959"}) {
            try {
                Class<?> type=Class.forName(name);
                for (Constructor<?> constructor:type.getConstructors()) {
                    Class<?>[] parameters=constructor.getParameterTypes();
                    if (parameters.length!=5 || !parameters[4].isInstance(player)) continue;
                    Constructor<?> vector=parameters[0].getConstructor(double.class,double.class,double.class);
                    Object start=vector.newInstance(origin.x(),origin.y(),origin.z());
                    Object end=vector.newInstance(origin.x()+direction.x()*distance,origin.y()+direction.y()*distance,origin.z()+direction.z()*distance);
                    Object context=constructor.newInstance(start,end,constant(parameters[2],"COLLIDER","field_17558"),constant(parameters[3],"NONE","field_1348"),player);
                    Object hit=ScriptApiAccess.call(world,new String[]{"clip","raycast","method_17742"},context);
                    Object kind=ScriptApiAccess.call(hit,new String[]{"getType","method_17783"});
                    if (kind==null) throw new IllegalStateException("World raycast result is unavailable");
                    if (kind.toString().equals("MISS")) return false;
                    Object at=ScriptApiAccess.call(hit,new String[]{"getLocation","getPos","method_17784"});
                    return at==null || position(at).distance(origin)<distance-1e-4;
                }
            } catch (ClassNotFoundException ignored) {}
            catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot test surface terrain visibility",error); }
        }
        throw new IllegalStateException("World raycast API is unavailable");
    }

    private static Object constant(Class<?> type,String... names) throws ReflectiveOperationException {
        for (String name:names) try { return type.getField(name).get(null); } catch (NoSuchFieldException ignored) {}
        throw new NoSuchFieldException(Arrays.toString(names));
    }
    static List<Object> registered(String core,String field) {
        try {
            Object source=Class.forName(core+".client.api.library.impl.FHud").getField(field).get(null);
            if (source instanceof Collection<?> collection) synchronized (collection) { return new ArrayList<>(collection); }
            return new ArrayList<>();
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("Registered draws are unavailable",error); }
    }
    static float tickDelta(Object client) {
        Object tracker=ScriptApiAccess.call(client,new String[]{"getDeltaTracker","getRenderTickCounter","method_61966"});
        Object delta=ScriptApiAccess.call(tracker,new String[]{"getGameTimeDeltaPartialTick","getTickProgress","method_60637"},false);
        if (delta==null) delta=ScriptApiAccess.call(client,new String[]{"getTickDelta","method_1488"});
        return (float)number(delta,1);
    }
    private static Vector3d position(Object value) {
        return new Vector3d(number(ScriptApiAccess.field(value,"x","field_1352"),0),
                number(ScriptApiAccess.field(value,"y","field_1351"),0),number(ScriptApiAccess.field(value,"z","field_1350"),0));
    }
    private static double number(Object value,double fallback) { return value instanceof Number number ? number.doubleValue():fallback; }
}
