package com.synapmc;

import java.util.*;

/** Immutable local coordinates. Stepped shapes are constructed from column boundaries in O(radius^2). */
public record ShapeMesh(List<ShapeMesh.Face> faces,List<ShapeMesh.Line> lines) {
    public enum Mode { SPHERE,CIRCLE,CYLINDER }
    public record Point(double x,double y,double z) {}
    public record Face(Point a,Point b,Point c,Point d) {}
    public record Line(Point a,Point b) {}
    private record Column(int x,int z) {}
    private record Span(double bottom,double top) {}
    private record EdgeKey(int axis,double a,double b) {}
    private record Event(double position,int normal,int change) {}
    private record Panel(int normal,double plane,double a,double b,double c,double d) {}
    private record PanelKey(int normal,double plane,double from,double to) {}

    public ShapeMesh { faces=List.copyOf(faces); lines=List.copyOf(lines); }

    public static ShapeMesh create(Mode mode,boolean smooth,double radius,double height) {
        if (!Double.isFinite(radius) || radius<=0 || !Double.isFinite(height) || height<=0)
            throw new IllegalArgumentException("Radius and height must be positive and finite");
        // Bound the mesh allocation, including accidental script values, before generating any geometry.
        if (!smooth && radius>128) throw new IllegalArgumentException("Block-stepped radius must be at most 128 blocks; use setSmooth(true) for larger shapes");
        ShapeMesh mesh=smooth ? smooth(mode,radius,height) : stepped(mode,radius,height);
        // Derive the outline from the closed boundary first, preserving both cylinder rims.
        if (mode==Mode.CYLINDER) return new ShapeMesh(mesh.faces.stream().filter(face->
                face.a.y!=face.b.y || face.a.y!=face.c.y || face.a.y!=face.d.y).toList(),mesh.lines);
        return mesh;
    }

    private static ShapeMesh stepped(Mode mode,double radius,double height) {
        Map<Column,Span> columns=new LinkedHashMap<>();
        int[] circle=mode==Mode.SPHERE ? null:circleWidths((int)Math.round(radius));
        int extent=circle==null ? (int)Math.floor(radius):circle.length-1;
        for (int x=-extent;x<=extent;x++) for (int z=-extent;z<=extent;z++) {
            double remaining=radius*radius-(double)x*x-(double)z*z;
            if (circle==null ? remaining<0 : Math.abs(x)>circle[Math.abs(z)]) continue;
            double half=mode==Mode.SPHERE ? Math.floor(Math.sqrt(remaining))+.5 : height/2;
            columns.put(new Column(x,z),new Span(-half,half));
        }
        List<Face> faces=new ArrayList<>();
        List<Integer> normals=new ArrayList<>();
        for (var entry:columns.entrySet()) {
            Column column=entry.getKey(); Span span=entry.getValue();
            double x=column.x-.5,z=column.z-.5;
            if (mode==Mode.CIRCLE) {
                face(faces,normals,1,0,x,x+1,z,z+1,1);
                continue;
            }
            face(faces,normals,1,span.top,x,x+1,z,z+1,1);
            face(faces,normals,1,span.bottom,x,x+1,z,z+1,-1);
            for (int direction=0;direction<4;direction++) {
                int dx=direction==0 ? -1 : direction==1 ? 1 : 0;
                int dz=direction==2 ? -1 : direction==3 ? 1 : 0;
                Span neighbor=columns.get(new Column(column.x+dx,column.z+dz));
                int axis=dx!=0 ? 0 : 2, sign=dx+dz;
                double plane=dx!=0 ? x+(dx>0 ? 1:0) : z+(dz>0 ? 1:0);
                double a=dx!=0 ? z:x;
                if (neighbor==null) face(faces,normals,axis,plane,a,a+1,span.bottom,span.top,sign);
                else {
                    if (span.bottom<neighbor.bottom) face(faces,normals,axis,plane,a,a+1,span.bottom,neighbor.bottom,sign);
                    if (span.top>neighbor.top) face(faces,normals,axis,plane,a,a+1,neighbor.top,span.top,sign);
                }
            }
        }
        mergeFaces(faces,normals);
        return new ShapeMesh(faces,edges(faces,normals));
    }

    /** Fill the symmetric midpoint outline so small disks have rounded caps rather than single-block tips. */
    private static int[] circleWidths(int radius) {
        int[] widths=new int[radius+1];
        int x=radius,z=0,error=1-radius;
        while (z<=x) {
            widths[z]=Math.max(widths[z],x);
            widths[x]=Math.max(widths[x],z);
            z++;
            if (error<0) error+=2*z+1;
            else { x--; error+=2*(z-x)+1; }
        }
        return widths;
    }

    /** Combine touching coplanar faces, including disk interiors and cylinder caps. */
    private static void mergeFaces(List<Face> faces,List<Integer> normals) {
        List<Panel> panels=new ArrayList<>();
        for (int i=0;i<faces.size();i++) {
            Face f=faces.get(i); int normal=normals.get(i),axis=normal/2;
            double plane=axis==0 ? f.a.x : axis==1 ? f.a.y:f.a.z;
            double minA=Double.POSITIVE_INFINITY,minB=minA,maxA=Double.NEGATIVE_INFINITY,maxB=maxA;
            for (Point p:new Point[]{f.a,f.b,f.c,f.d}) {
                double a=axis==0 ? p.z:p.x,b=axis==1 ? p.z:p.y;
                minA=Math.min(minA,a); maxA=Math.max(maxA,a); minB=Math.min(minB,b); maxB=Math.max(maxB,b);
            }
            panels.add(new Panel(normal,plane,minA,maxA,minB,maxB));
        }
        int previous;
        do {
            previous=panels.size();
            for (boolean alongA:new boolean[]{true,false}) {
                Map<PanelKey,List<Panel>> groups=new LinkedHashMap<>();
                for (Panel p:panels) groups.computeIfAbsent(new PanelKey(p.normal,p.plane,alongA ? p.c:p.a,alongA ? p.d:p.b),ignored->new ArrayList<>()).add(p);
                panels=new ArrayList<>();
                for (List<Panel> group:groups.values()) {
                    group.sort(Comparator.comparingDouble(p->alongA ? p.a:p.c));
                    Panel current=null;
                    for (Panel p:group) {
                        if (current!=null && (alongA ? current.b==p.a : current.d==p.c))
                            current=new Panel(p.normal,p.plane,alongA ? current.a:p.a,p.b,alongA ? p.c:current.c,p.d);
                        else { if (current!=null) panels.add(current); current=p; }
                    }
                    if (current!=null) panels.add(current);
                }
            }
        } while (panels.size()<previous);
        faces.clear(); normals.clear();
        for (Panel p:panels) face(faces,normals,p.normal/2,p.plane,p.a,p.b,p.c,p.d,p.normal%2==0 ? -1:1);
    }

    private static void face(List<Face> faces,List<Integer> normals,int axis,double plane,
                             double a,double b,double c,double d,int sign) {
        Point p=point(axis,plane,a,c),q=point(axis,plane,b,c),r=point(axis,plane,b,d),s=point(axis,plane,a,d);
        faces.add(sign*(axis==2 ? 1:-1)>0 ? new Face(p,q,r,s) : new Face(s,r,q,p));
        normals.add(axis*2+(sign>0 ? 1:0));
    }
    private static Point point(int axis,double plane,double a,double b) {
        return axis==0 ? new Point(plane,b,a) : axis==1 ? new Point(a,plane,b) : new Point(a,b,plane);
    }

    /** Sweep edge intervals to remove shared coplanar seams and duplicate crease lines. */
    private static List<Line> edges(List<Face> faces,List<Integer> normals) {
        Map<EdgeKey,List<Event>> groups=new LinkedHashMap<>();
        for (int i=0;i<faces.size();i++) {
            Face f=faces.get(i); Point[] points={f.a,f.b,f.c,f.d};
            for (int j=0;j<4;j++) {
                Point p=points[j],q=points[(j+1)%4];
                int axis=p.x!=q.x ? 0 : p.y!=q.y ? 1:2;
                double start=axis==0 ? p.x : axis==1 ? p.y:p.z;
                double end=axis==0 ? q.x : axis==1 ? q.y:q.z;
                EdgeKey key=new EdgeKey(axis,axis==0 ? p.y:p.x,axis==2 ? p.y:p.z);
                List<Event> events=groups.computeIfAbsent(key,ignored->new ArrayList<>());
                events.add(new Event(Math.min(start,end),normals.get(i),1));
                events.add(new Event(Math.max(start,end),normals.get(i),-1));
            }
        }
        List<Line> lines=new ArrayList<>();
        for (var group:groups.entrySet()) {
            List<Event> events=group.getValue(); events.sort(Comparator.comparingDouble(Event::position));
            int[] active=new int[6]; double open=Double.NaN;
            for (int i=0;i<events.size();) {
                double at=events.get(i).position;
                while (i<events.size() && events.get(i).position==at) {
                    Event event=events.get(i++); active[event.normal]+=event.change;
                }
                int count=0,distinct=0;
                for (int n:active) { count+=n; if (n>0) distinct++; }
                boolean draw=count==1 || distinct>1;
                if (draw && Double.isNaN(open)) open=at;
                if (!draw && !Double.isNaN(open)) {
                    EdgeKey k=group.getKey(); lines.add(new Line(edgePoint(k,open),edgePoint(k,at))); open=Double.NaN;
                }
            }
        }
        return lines;
    }
    private static Point edgePoint(EdgeKey key,double along) {
        return key.axis==0 ? new Point(along,key.a,key.b) : key.axis==1 ? new Point(key.a,along,key.b) : new Point(key.a,key.b,along);
    }

    private static ShapeMesh smooth(Mode mode,double radius,double height) {
        int segments=(int)Math.max(16,Math.min(128,Math.ceil(radius*Math.PI*4)));
        segments=(segments+3)/4*4;
        List<Face> faces=new ArrayList<>(); List<Line> lines=new ArrayList<>();
        if (mode==Mode.SPHERE) {
            int rings=segments/2;
            for (int j=0;j<rings;j++) for (int i=0;i<segments;i++) {
                Point a=sphere(radius,j,rings,i,segments),b=sphere(radius,j,rings,i+1,segments);
                Point c=sphere(radius,j+1,rings,i+1,segments),d=sphere(radius,j+1,rings,i,segments);
                faces.add(new Face(d,c,b,a));
                lines.add(new Line(a,d));
                if (j>0) lines.add(new Line(a,b));
            }
        } else for (int i=0;i<segments;i++) {
            double bottom=mode==Mode.CIRCLE ? 0:-height/2,top=mode==Mode.CIRCLE ? 0:height/2;
            Point a=ring(radius,bottom,i,segments),b=ring(radius,bottom,i+1,segments);
            Point c=ring(radius,top,i+1,segments),d=ring(radius,top,i,segments);
            Point low=new Point(0,bottom,0),high=new Point(0,top,0);
            faces.add(mode==Mode.CIRCLE ? new Face(low,b,a,a):new Face(low,a,b,b)); lines.add(new Line(a,b));
            if (mode==Mode.CYLINDER) {
                faces.add(new Face(d,c,b,a)); faces.add(new Face(high,c,d,d));
                lines.add(new Line(d,c)); lines.add(new Line(a,d));
            }
        }
        return new ShapeMesh(faces,lines);
    }
    private static Point sphere(double r,int ring,int rings,int segment,int segments) {
        if (ring==0) return new Point(0,-r,0);
        if (ring==rings) return new Point(0,r,0);
        double angle=Math.PI*ring/rings-Math.PI/2;
        return ring(r*Math.cos(angle),r*Math.sin(angle),segment,segments);
    }
    private static Point ring(double r,double y,int segment,int segments) {
        double angle=2*Math.PI*(segment%segments)/segments;
        return new Point(r*Math.cos(angle),y,r*Math.sin(angle));
    }
}
