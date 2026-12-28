package com.synapmc;

import java.lang.reflect.*;
import java.util.*;
import org.joml.Matrix4d;
import org.joml.Matrix4fc;

/** Clips native world vertices, including their texture/color attributes, in surface coordinates. */
public final class SurfaceClip implements AutoCloseable {
    public record Region(List<Plane> planes) { public Region { planes=List.copyOf(planes); } }
    public record Plane(double x,double y,double z,double w) {
        double distance(Vertex v) { return x*v.x+y*v.y+z*v.z+w; }
    }
    private static final ThreadLocal<SurfaceClip> CURRENT=new ThreadLocal<>();
    private final SurfaceClip previous;
    private final Region region;
    private final IdentityHashMap<Object,Vertices> consumers=new IdentityHashMap<>();
    private SurfaceClip(Region region) { flush(); previous=CURRENT.get(); this.region=region; CURRENT.set(this); }
    public static Region current() { SurfaceClip clip=CURRENT.get(); return clip==null ? null:clip.region; }
    public static SurfaceClip activate(Region region) { return new SurfaceClip(region); }
    public static SurfaceClip rectangle(Matrix4fc pose,double x,double y,double width,double height) {
        Matrix4d inverse=new Matrix4d(pose).invert();
        List<Plane> planes=new ArrayList<>();
        if (current()!=null) planes.addAll(current().planes());
        planes.add(new Plane(inverse.m00(),inverse.m10(),inverse.m20(),inverse.m30()-x));
        planes.add(new Plane(-inverse.m00(),-inverse.m10(),-inverse.m20(),x+width-inverse.m30()));
        planes.add(new Plane(inverse.m01(),inverse.m11(),inverse.m21(),inverse.m31()-y));
        planes.add(new Plane(-inverse.m01(),-inverse.m11(),-inverse.m21(),y+height-inverse.m31()));
        return activate(new Region(planes));
    }
    public static void flush() {
        SurfaceClip clip=CURRENT.get();
        if (clip!=null) for (Vertices vertices:clip.consumers.values()) vertices.finish();
    }
    @Override public void close() {
        try { flush(); }
        finally { if (previous==null) CURRENT.remove(); else CURRENT.set(previous); }
    }
    /** Called both by buffered surfaces and the deferred feature renderer's vertex-builder hook. */
    public static Object consumer(Object delegate,Object layer) {
        SurfaceClip clip=CURRENT.get();
        if (clip==null || clip.region==null) return delegate;
        if (Proxy.isProxyClass(delegate.getClass()) && Proxy.getInvocationHandler(delegate) instanceof Vertices old) delegate=old.delegate;
        Vertices vertices=clip.consumers.get(delegate);
        if (vertices==null || vertices.layer!=layer) {
            if (vertices!=null) vertices.finish();
            vertices=new Vertices(delegate,layer,clip.region);
            clip.consumers.put(delegate,vertices);
        }
        return vertices.proxy;
    }
    public static Object provider(Object delegate) {
        if (Proxy.isProxyClass(delegate.getClass()) && Proxy.getInvocationHandler(delegate) instanceof Provider old) delegate=old.delegate;
        for (Class<?> api:interfaces(delegate.getClass())) for (Method method:api.getMethods())
            if (method.getParameterCount()==1 && method.getReturnType().isInterface()
                    && Set.of("getBuffer","method_73477").contains(method.getName()))
                return Proxy.newProxyInstance(api.getClassLoader(),new Class<?>[]{api},new Provider(delegate));
        throw new IllegalStateException("Surface vertex provider is unavailable");
    }
    private record Provider(Object delegate) implements InvocationHandler {
        @Override public Object invoke(Object proxy,Method method,Object[] args) throws Throwable {
            if (method.getDeclaringClass()==Object.class) return objectMethod(proxy,method,args);
            flush(); // Native immediate providers may flush the old layer while acquiring another.
            try {
                Object result=method.invoke(delegate,args);
                return args!=null && args.length==1 && method.getReturnType().isInterface() ? consumer(result,args[0]):result;
            } catch (InvocationTargetException error) { throw error.getCause(); }
        }
    }
    private static Set<Class<?>> interfaces(Class<?> type) {
        Set<Class<?>> result=new LinkedHashSet<>();
        for (;type!=null;type=type.getSuperclass()) for (Class<?> api:type.getInterfaces()) { result.add(api); result.addAll(interfaces(api)); }
        return result;
    }
    private static Object objectMethod(Object proxy,Method method,Object[] args) {
        return switch (method.getName()) {
            case "equals" -> proxy==args[0];
            case "hashCode" -> System.identityHashCode(proxy);
            default -> "Clipped surface vertices";
        };
    }
    private static final class Vertex {
        double x,y,z;
        final LinkedHashMap<Method,double[]> attributes=new LinkedHashMap<>();
        Vertex(double x,double y,double z) { this.x=x; this.y=y; this.z=z; }
        Vertex mix(Vertex other,double t) {
            Vertex v=new Vertex(x+(other.x-x)*t,y+(other.y-y)*t,z+(other.z-z)*t);
            attributes.forEach((method,a)-> {
                double[] b=other.attributes.getOrDefault(method,a),out=a.clone();
                for (int i=0;i<out.length;i++) out[i]+= (b[i]-a[i])*t;
                v.attributes.put(method,out);
            });
            return v;
        }
    }
    private static final class Vertices implements InvocationHandler {
        final Object delegate,proxy,layer;
        final Region region;
        final int primitive;
        final Method position;
        Method end;
        Vertex pending;
        final List<Vertex> vertices=new ArrayList<>();
        Vertices(Object delegate,Object layer,Region region) {
            this.delegate=delegate; this.region=region; this.layer=layer;
            Class<?> api=null; Method found=null;
            for (Class<?> candidate:interfaces(delegate.getClass())) for (Method method:candidate.getMethods())
                if (Set.of("addVertex","vertex","method_22912").contains(method.getName()) && method.getParameterCount()==3
                        && method.getParameterTypes()[0].isPrimitive()) { api=candidate; found=method; }
            if (found==null) throw new IllegalStateException("Surface vertex API is unavailable");
            position=found;
            for (Method method:api.getMethods()) if (Set.of("endVertex","next","method_1344").contains(method.getName()) && method.getParameterCount()==0) end=method;
            Object mode=ScriptApiAccess.call(layer,new String[]{"primitiveTopology","mode","getDrawMode","method_23033"});
            String name=String.valueOf(mode);
            primitive=name.contains("LINE") ? 2:name.contains("TRIANGLE") ? 3:name.contains("POINT") ? 1:4;
            proxy=Proxy.newProxyInstance(api.getClassLoader(),new Class<?>[]{api},this);
        }
        @Override public Object invoke(Object proxy,Method method,Object[] args) throws Throwable {
            if (method.getDeclaringClass()==Object.class) return objectMethod(proxy,method,args);
            if (method.isDefault()) return InvocationHandler.invokeDefault(proxy,method,args);
            if (method.equals(position)) {
                finishVertex();
                pending=new Vertex(((Number)args[0]).doubleValue(),((Number)args[1]).doubleValue(),((Number)args[2]).doubleValue());
            } else if (method.equals(end)) finishVertex();
            else if (pending!=null && args!=null && Arrays.stream(args).allMatch(Number.class::isInstance)) {
                // Reloaded's packed color overload is abstract; interpolate its channels separately.
                if (method.getName().equals("setColor") && args.length==1 && args[0] instanceof Integer color) {
                    Method channels=method.getDeclaringClass().getMethod("setColor",int.class,int.class,int.class,int.class);
                    pending.attributes.put(channels,new double[]{color>>16&255,color>>8&255,color&255,color>>>24});
                } else pending.attributes.put(method,Arrays.stream(args).mapToDouble(value->((Number)value).doubleValue()).toArray());
            } else {
                try { method.invoke(delegate,args); } catch (InvocationTargetException error) { throw error.getCause(); }
            }
            return method.getReturnType()==void.class ? null:proxy;
        }
        void finish() { finishVertex(); }
        private void finishVertex() {
            if (pending==null) return;
            vertices.add(pending); pending=null;
            if (vertices.size()==primitive) {
                List<Vertex> clipped=clip(vertices,region,primitive);
                if (primitive!=4 || clipped.size()==4) for (Vertex v:clipped) emit(v);
                else for (int i=1;i+1<clipped.size();i++) { emit(clipped.get(0)); emit(clipped.get(i)); emit(clipped.get(i+1)); emit(clipped.get(i+1)); }
                vertices.clear();
            }
        }
        private void emit(Vertex vertex) {
            call(position,new double[]{vertex.x,vertex.y,vertex.z});
            vertex.attributes.forEach(this::call);
            if (end!=null) call(end,new double[0]);
        }
        private void call(Method method,double[] values) {
            Object[] args=new Object[values.length]; Class<?>[] types=method.getParameterTypes();
            for (int i=0;i<values.length;i++) {
                if (types[i]==float.class) args[i]=(float)values[i];
                else if (types[i]==double.class) args[i]=values[i];
                else args[i]=(int)Math.round(values[i]);
            }
            try { method.invoke(delegate,args); }
            catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot emit clipped surface vertex",error); }
        }
    }
    private static List<Vertex> clip(List<Vertex> input,Region region,int primitive) {
        List<Vertex> polygon=new ArrayList<>(input);
        for (Plane plane:region.planes()) {
            if (polygon.isEmpty()) break;
            List<Vertex> output=new ArrayList<>();
            if (primitive<=2) {
                Vertex a=polygon.get(0),b=polygon.get(polygon.size()-1);
                double da=plane.distance(a),db=plane.distance(b);
                if (da>=0 && db>=0) continue;
                if (da<0 && db<0) return List.of();
                Vertex cross=a.mix(b,da/(da-db));
                output.add(da<0 ? cross:a); output.add(db<0 ? cross:b);
            } else {
                Vertex a=polygon.get(polygon.size()-1); double da=plane.distance(a);
                for (Vertex b:polygon) {
                    double db=plane.distance(b);
                    if ((da>=0)!=(db>=0)) output.add(a.mix(b,da/(da-db)));
                    if (db>=0) output.add(b);
                    a=b; da=db;
                }
            }
            polygon=output;
        }
        if (primitive==3 && polygon.size()>3) {
            List<Vertex> triangles=new ArrayList<>();
            for (int i=1;i+1<polygon.size();i++) { triangles.add(polygon.get(0)); triangles.add(polygon.get(i)); triangles.add(polygon.get(i+1)); }
            return triangles;
        }
        return polygon;
    }
}
