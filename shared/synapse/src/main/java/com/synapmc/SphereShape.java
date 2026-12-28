package com.synapmc;

import java.lang.reflect.Proxy;
import java.util.List;

/** A single Draw3D element owning all boundary geometry of a built shape. */
public final class SphereShape {
    final ShapeMesh mesh;
    final double x,y,z;
    final int color,fillColor;
    final boolean fill,cull;
    volatile Object nativeGizmo;
    private final Object parent,element;

    SphereShape(Object parent,String corePackage,ShapeMesh mesh,double x,double y,double z,
                int color,int fillColor,boolean fill,boolean cull) {
        this.parent=parent; this.mesh=mesh; this.x=x; this.y=y; this.z=z;
        this.color=color; this.fillColor=fillColor; this.fill=fill; this.cull=cull;
        try {
            String apiName=corePackage+".client.api.classes.render.components3d.RenderElement3D";
            Class<?> api=Class.forName(apiName,true,parent.getClass().getClassLoader());
            element=Proxy.newProxyInstance(api.getClassLoader(),new Class<?>[]{api},(proxy,method,args)-> {
                switch (method.getName()) {
                    case "render": ShapeRendering.render(this,args); return null;
                    case "compareTo": return proxy.getClass().getCanonicalName().compareTo(args[0].getClass().getCanonicalName());
                    case "compareToSame": return 0;
                    case "equals": return proxy==args[0];
                    case "hashCode": return System.identityHashCode(proxy);
                    case "toString": return "SphereBuilder boundary mesh";
                    default: throw new UnsupportedOperationException(method.toString());
                }
            });
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("sphereBuilder requires the Draw3D element API from JsMacros 1.8.4 or later",error); }
    }

    public SphereShape add() {
        List<?> source=CuboidMerge.source(parent);
        synchronized (source) {
            if (source.stream().noneMatch(value->value==element)) {
                // Use the public mutator so mergeCuboids' cached render view is invalidated.
                ScriptApiAccess.call(parent,new String[]{"reAddElement"},element);
            }
        }
        return this;
    }
    public SphereShape remove() {
        List<?> source=CuboidMerge.source(parent);
        synchronized (source) {
            if (source.removeIf(value->value==element)) {
                ScriptApiAccess.call(parent,new String[]{"synapmc$invalidateCuboids"});
            }
        }
        return this;
    }
    public Object getElement() { return element; }
    public int getFaceCount() { return mesh.faces().size(); }
    public int getLineCount() { return mesh.lines().size(); }
}
