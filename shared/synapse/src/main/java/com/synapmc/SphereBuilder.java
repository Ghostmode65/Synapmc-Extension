package com.synapmc;

/** Builds a cached boundary mesh instead of a collection of full block boxes. */
public final class SphereBuilder {
    private final Object parent;
    private final String corePackage;
    private double x = .5, y = .5, z = .5, offsetX, offsetY, offsetZ, radius = 1, height = 1;
    private boolean cull = true, fill, smooth;
    private int color = 0xff00ffff, fillColor = 0x4000ffff;
    private ShapeMesh.Mode mode = ShapeMesh.Mode.SPHERE;

    public SphereBuilder(Object parent, String corePackage) { this.parent = parent; this.corePackage = corePackage; }

    public SphereBuilder setBlock(Object blockpos) {
        if (blockpos == null) throw new IllegalArgumentException("Block position is required");
        double px = coordinate(blockpos, "x", "getX", "method_10263");
        double py = coordinate(blockpos, "y", "getY", "method_10264");
        double pz = coordinate(blockpos, "z", "getZ", "method_10260");
        x = px + .5; y = py + .5; z = pz + .5;
        return this;
    }
    public SphereBuilder setBlock(int x, int y, int z) { this.x=x+.5; this.y=y+.5; this.z=z+.5; return this; }
    public SphereBuilder setRadius(double radius) { positive(radius,"Radius"); this.radius=radius; return this; }
    public SphereBuilder offset(double x, double y, double z) {
        finite(x,"Offset X"); finite(y,"Offset Y"); finite(z,"Offset Z");
        offsetX=x; offsetY=y; offsetZ=z; return this;
    }
    public SphereBuilder cull() { return cull(true); }
    public SphereBuilder cull(boolean enabled) { cull=enabled; return this; }
    public SphereBuilder fillSphere() { return fillSphere(true); }
    public SphereBuilder fillSphere(boolean enabled) { fill=enabled; return this; }
    public SphereBuilder setSmooth(boolean enabled) { smooth=enabled; return this; }
    public SphereBuilder doCircle(boolean enabled) {
        if (enabled) mode=ShapeMesh.Mode.CIRCLE;
        else if (mode==ShapeMesh.Mode.CIRCLE) mode=ShapeMesh.Mode.SPHERE;
        return this;
    }
    public SphereBuilder doCylinder(boolean enabled, double height) {
        if (enabled) { positive(height,"Cylinder height"); this.height=height; mode=ShapeMesh.Mode.CYLINDER; }
        else if (mode==ShapeMesh.Mode.CYLINDER) mode=ShapeMesh.Mode.SPHERE;
        return this;
    }
    public SphereBuilder doSphere() { mode=ShapeMesh.Mode.SPHERE; return this; }
    public SphereBuilder setColor(int color) {
        this.color=opaqueRgb(color); fillColor=(fillColor&0xff000000)|(color&0xffffff); return this;
    }
    public SphereBuilder setColor(int color, int alpha) { this.color=rgba(color,alpha); fillColor=this.color; return this; }
    public SphereBuilder setFillColor(int color) { fillColor=(color&0xff000000)==0 ? (0x40000000|color) : color; return this; }
    public SphereBuilder setFillColor(int color, int alpha) { fillColor=rgba(color,alpha); return this; }

    public SphereShape build() {
        return new SphereShape(parent, corePackage, ShapeMesh.create(mode,smooth,radius,height),
                x+offsetX,y+offsetY,z+offsetZ,color,fillColor,fill,cull);
    }
    public SphereShape buildAndAdd() { return build().add(); }

    private static int opaqueRgb(int color) { return (color&0xff000000)==0 ? (0xff000000|color) : color; }
    private static int rgba(int color,int alpha) {
        if (alpha<0 || alpha>255) throw new IllegalArgumentException("Alpha must be between 0 and 255");
        return (color&0xffffff)|(alpha<<24);
    }
    private static double coordinate(Object position,String axis,String... names) {
        Object value=ScriptApiAccess.call(position,names);
        if (value==null) value=ScriptApiAccess.field(position,axis);
        if (!(value instanceof Number number)) throw new IllegalArgumentException("Block position must provide X, Y, and Z");
        double result=number.doubleValue(); finite(result,"Block coordinate"); return result;
    }
    private static void finite(double value,String name) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException(name+" must be finite");
    }
    private static void positive(double value,String name) {
        finite(value,name);
        if (value<=0) throw new IllegalArgumentException(name+" must be positive");
    }
}
