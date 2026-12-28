package com.synapmc;

import java.lang.reflect.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Batches meshes through each edition's native rendering path without creating per-block ESP boxes. */
public final class ShapeRendering {
    private ShapeRendering() {}

    public static void render(SphereShape shape,Object[] args) {
        // Reloaded's native boxes also submit world-space gizmos; one gizmo owns the whole mesh.
        if (available("net.minecraft.gizmos.Gizmos")) { gizmo(shape); return; }
        Object matrices=ScriptApiAccess.call(args[0],new String[]{"getMatrices","method_51448"});
        if (matrices==null) matrices=args[0];
        ScriptApiAccess.call(matrices,new String[]{"pushPose","push","method_22903"});
        try {
            ScriptApiAccess.call(matrices,new String[]{"translate","method_22904"},shape.x,shape.y,shape.z);
            Object entry=ScriptApiAccess.call(matrices,new String[]{"last","peek","method_23760"});
            Matrix4f matrix=(Matrix4f)ScriptApiAccess.call(entry,new String[]{"pose","getPositionMatrix","method_23761"});
            if (matrix==null) throw new IllegalStateException("Shape render matrix is unavailable");
            Object provider=args.length>=3 ? args[1]:null;
            if (provider!=null && find(provider.getClass(),new String[]{"getBuffer","method_22991"},1)!=null)
                buffered(shape,provider,matrix);
            else immediate(shape,matrix);
        } finally { ScriptApiAccess.call(matrices,new String[]{"popPose","pop","method_22909"}); }
    }

    private static void buffered(SphereShape shape,Object provider,Matrix4f matrix) {
        Class<?> layers=type("net.minecraft.class_1921");
        if (shape.fill && (shape.fillColor>>>24)!=0) {
            Object layer=stat(layers,new String[]{"getDebugQuads","method_49042"});
            Object buffer=ScriptApiAccess.call(provider,new String[]{"getBuffer","method_22991"},SurfaceBackRendering.layer(layer,!shape.cull));
            faces(shape,new Writer(buffer,matrix,false),shape.fillColor);
        }
        if ((shape.color>>>24)!=0) {
            Object layer=stat(layers,new String[]{"getLines","method_23594"});
            Object buffer=ScriptApiAccess.call(provider,new String[]{"getBuffer","method_22991"},SurfaceBackRendering.layer(layer,!shape.cull));
            lines(shape,new Writer(buffer,matrix,true),shape.color);
        }
    }

    private static void immediate(SphereShape shape,Matrix4f matrix) {
        Class<?> system=type("com.mojang.blaze3d.systems.RenderSystem");
        if (!shape.cull) stat(system,new String[]{"disableDepthTest"});
        try {
            if (shape.fill && (shape.fillColor>>>24)!=0) {
                stat(system,new String[]{"disableCull"});
                try { batch(shape,matrix,true); }
                finally { stat(system,new String[]{"enableCull"}); }
            }
            if ((shape.color>>>24)!=0) {
                stat(system,new String[]{"lineWidth"},2.5f);
                batch(shape,matrix,false);
            }
        } finally { if (!shape.cull) stat(system,new String[]{"enableDepthTest"}); }
    }

    private static void batch(SphereShape shape,Matrix4f matrix,boolean fill) {
        Object tess=stat(type("net.minecraft.class_289"),new String[]{"getInstance","method_1348"});
        Object mode=field(type("net.minecraft.class_293$class_5596"),fill ? "QUADS":"DEBUG_LINES",fill ? "field_27382":"field_29344");
        Object format=field(type("net.minecraft.class_290"),"POSITION_COLOR","field_1576");
        Object buffer;
        Method modern=find(tess.getClass(),new String[]{"begin","method_60827"},2);
        if (modern!=null) buffer=invoke(modern,tess,mode,format);
        else {
            buffer=ScriptApiAccess.call(tess,new String[]{"getBuffer","method_1349"});
            call(buffer,new String[]{"begin","method_1328"},mode,format);
        }
        Writer writer=new Writer(buffer,matrix,false);
        if (fill) faces(shape,writer,shape.fillColor); else lines(shape,writer,shape.color);
        if (modern==null) call(tess,new String[]{"draw","method_1350"});
        else {
            Object built=call(buffer,new String[]{"end","method_60800"});
            stat(type("net.minecraft.class_286"),new String[]{"drawWithGlobalProgram","method_43433"},built);
        }
    }

    private static void faces(SphereShape shape,Writer writer,int color) {
        for (ShapeMesh.Face f:shape.mesh.faces()) {
            writer.vertex(f.a(),color,null); writer.vertex(f.b(),color,null);
            writer.vertex(f.c(),color,null); writer.vertex(f.d(),color,null);
        }
    }
    private static void lines(SphereShape shape,Writer writer,int color) {
        for (ShapeMesh.Line line:shape.mesh.lines()) {
            Vector3f normal=writer.normal ? writer.matrix.transformDirection(new Vector3f(
                    (float)(line.b().x()-line.a().x()),(float)(line.b().y()-line.a().y()),(float)(line.b().z()-line.a().z()))).normalize():null;
            writer.vertex(line.a(),color,normal); writer.vertex(line.b(),color,normal);
        }
    }

    /** Resolve vertex methods once per batch, rather than scanning reflection methods for every vertex. */
    private static final class Writer {
        final Object buffer;
        final Matrix4f matrix;
        final boolean normal;
        final Method position,color,end,setNormal;
        final Vector3f scratch=new Vector3f();
        Writer(Object buffer,Matrix4f matrix,boolean normal) {
            this.buffer=buffer; this.matrix=matrix; this.normal=normal;
            position=required(buffer.getClass(),new String[]{"vertex","method_22912"},float.class,float.class,float.class);
            color=required(buffer.getClass(),new String[]{"color","method_1336"},int.class,int.class,int.class,int.class);
            end=find(buffer.getClass(),new String[]{"next","endVertex","method_1344"},0);
            setNormal=normal ? required(buffer.getClass(),new String[]{"normal","method_22914"},float.class,float.class,float.class):null;
        }
        void vertex(ShapeMesh.Point point,int rgba,Vector3f n) {
            matrix.transformPosition(scratch.set((float)point.x(),(float)point.y(),(float)point.z()));
            invoke(position,buffer,scratch.x,scratch.y,scratch.z);
            invoke(color,buffer,(rgba>>16)&255,(rgba>>8)&255,rgba&255,(rgba>>>24));
            if (normal) invoke(setNormal,buffer,n.x,n.y,n.z);
            if (end!=null) invoke(end,buffer);
        }
    }

    private static void gizmo(SphereShape shape) {
        Class<?> api=type("net.minecraft.gizmos.Gizmo");
        Class<?> vector=type("net.minecraft.world.phys.Vec3");
        // Cache world-space vertices and native primitive methods with this immutable shape.
        Object nativeGizmo=shape.nativeGizmo;
        if (nativeGizmo==null) {
            try {
                Constructor<?> constructor=vector.getConstructor(double.class,double.class,double.class);
                java.util.Map<ShapeMesh.Point,Object> vertices=new java.util.HashMap<>();
                java.util.function.Function<ShapeMesh.Point,Object> vertex=p->vertices.computeIfAbsent(p,key-> {
                    try { return constructor.newInstance(shape.x+key.x(),shape.y+key.y(),shape.z+key.z()); }
                    catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
                });
                Object[][] quads=shape.fill ? shape.mesh.faces().stream().map(f->new Object[]{vertex.apply(f.a()),vertex.apply(f.b()),vertex.apply(f.c()),vertex.apply(f.d())}).toArray(Object[][]::new):new Object[0][];
                Object[][] edges=shape.mesh.lines().stream().map(l->new Object[]{vertex.apply(l.a()),vertex.apply(l.b())}).toArray(Object[][]::new);
                Class<?> primitives=type("net.minecraft.gizmos.GizmoPrimitives");
                Method quad=required(primitives,new String[]{"addQuad"},vector,vector,vector,vector,int.class);
                Method line=required(primitives,new String[]{"addLine"},vector,vector,int.class,float.class);
                nativeGizmo=Proxy.newProxyInstance(api.getClassLoader(),new Class<?>[]{api},(proxy,method,args)-> {
                    if (method.getName().equals("emit")) {
                        float opacity=((Number)args[1]).floatValue();
                        int fill=fade(shape.fillColor,opacity),outline=fade(shape.color,opacity);
                        if ((fill>>>24)!=0) for (Object[] q:quads) invoke(quad,args[0],q[0],q[1],q[2],q[3],fill);
                        if ((outline>>>24)!=0) for (Object[] e:edges) invoke(line,args[0],e[0],e[1],outline,2.5f);
                        return null;
                    }
                    if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
                    if (method.getName().equals("equals")) return proxy==args[0];
                    return "SphereBuilder mesh gizmo";
                });
                shape.nativeGizmo=nativeGizmo;
            } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot create shape gizmo",error); }
        }
        Object properties=stat(type("net.minecraft.gizmos.Gizmos"),new String[]{"addGizmo"},nativeGizmo);
        if (!shape.cull) call(properties,new String[]{"setAlwaysOnTop"});
    }
    private static int fade(int color,float opacity) { return (color&0xffffff)|(Math.min(255,Math.max(0,Math.round((color>>>24)*opacity)))<<24); }

    private static boolean available(String name) {
        try { Class.forName(name,false,ShapeRendering.class.getClassLoader()); return true; }
        catch (ClassNotFoundException error) { return false; }
    }
    private static Class<?> type(String name) {
        try { return Class.forName(name); }
        catch (ClassNotFoundException error) { throw new IllegalStateException("Shape rendering API is unavailable: "+name,error); }
    }
    private static Object field(Class<?> type,String... names) {
        for (String name:names) try { return type.getField(name).get(null); } catch (NoSuchFieldException ignored) {}
        catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
        throw new IllegalStateException("Shape rendering constant is unavailable: "+java.util.Arrays.toString(names));
    }
    private static Object stat(Class<?> type,String[] names,Object... args) { return invoke(findRequired(type,names,args.length),null,args); }
    private static Object call(Object owner,String[] names,Object... args) { return invoke(findRequired(owner.getClass(),names,args.length),owner,args); }
    private static Method findRequired(Class<?> type,String[] names,int count) {
        Method method=find(type,names,count);
        if (method==null) throw new IllegalStateException("Shape rendering method is unavailable: "+java.util.Arrays.toString(names));
        return method;
    }
    private static Method find(Class<?> type,String[] names,int count) {
        for (String name:names) for (Method method:type.getMethods()) if (method.getName().equals(name) && method.getParameterCount()==count) {
            method.setAccessible(true); return method;
        }
        return null;
    }
    private static Method required(Class<?> type,String[] names,Class<?>... parameters) {
        for (String name:names) try { Method method=type.getMethod(name,parameters); method.setAccessible(true); return method; }
        catch (NoSuchMethodException ignored) {}
        throw new IllegalStateException("Shape vertex method is unavailable: "+java.util.Arrays.toString(names));
    }
    private static Object invoke(Method method,Object owner,Object... args) {
        try { return method.invoke(owner,args); }
        catch (InvocationTargetException error) { throw new IllegalStateException("Shape rendering failed: "+method.getName(),error.getCause()); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
    }
}
