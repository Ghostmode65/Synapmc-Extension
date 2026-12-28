package com.synapmc;

import java.lang.reflect.Method;
import org.joml.Matrix3x2d;
import org.joml.Vector2d;

/** Balanced clipping scope, including native nested scissor restoration. */
public final class GuiClip implements AutoCloseable {
    private static final ThreadLocal<java.util.Deque<double[]>> scopes=ThreadLocal.withInitial(java.util.ArrayDeque::new);
    private final Object context;
    private final boolean nativeClip;
    private boolean oldEnabled;
    private int[] oldBox;
    public GuiClip(Object context,Matrix3x2d matrix,int x,int y,int width,int height) {
        this.context=context;
        double[] bounds={Double.POSITIVE_INFINITY,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY,Double.NEGATIVE_INFINITY};
        for (int dx:new int[]{0,width}) for (int dy:new int[]{0,height}) {
            Vector2d point=matrix.transformPosition(x+dx,y+dy,new Vector2d());
            bounds[0]=Math.min(bounds[0],point.x); bounds[1]=Math.min(bounds[1],point.y);
            bounds[2]=Math.max(bounds[2],point.x); bounds[3]=Math.max(bounds[3],point.y);
        }
        double[] outer=currentBounds();
        if (outer!=null) { bounds[0]=Math.max(bounds[0],outer[0]); bounds[1]=Math.max(bounds[1],outer[1]); bounds[2]=Math.min(bounds[2],outer[2]); bounds[3]=Math.min(bounds[3],outer[3]); }
        nativeClip=has(context,"enableScissor","method_44379");
        // Modern GUI scissor APIs transform local coordinates with their current pose.
        if (nativeClip) {
            Object pose=ScriptApiAccess.call(context,new String[]{"pose","getMatrices","method_51448"});
            if (pose instanceof org.joml.Matrix3x2fc) GuiTransforms.invoke(context,new String[]{"enableScissor","method_44379"},x,y,x+width,y+height);
            else GuiTransforms.invoke(context,new String[]{"enableScissor","method_44379"},(int)Math.floor(bounds[0]),(int)Math.floor(bounds[1]),(int)Math.ceil(bounds[2]),(int)Math.ceil(bounds[3]));
            scopes.get().push(bounds);
            return;
        }
        Vector2d a=matrix.transformPosition(x,y,new Vector2d()),b=matrix.transformPosition(x+width,y+height,new Vector2d());
        Object window=ScriptApiAccess.call(ScriptApiAccess.client(),new String[]{"getWindow","method_22683"});
        double scale=((Number)ScriptApiAccess.call(window,new String[]{"getGuiScale","getScaleFactor","method_4495"})).doubleValue();
        int pixels=((Number)ScriptApiAccess.call(window,new String[]{"getHeight","getScreenHeight","method_4507"})).intValue();
        int left=(int)Math.floor(Math.min(a.x,b.x)*scale),right=(int)Math.ceil(Math.max(a.x,b.x)*scale);
        int bottom=pixels-(int)Math.ceil(Math.max(a.y,b.y)*scale),top=pixels-(int)Math.floor(Math.min(a.y,b.y)*scale);
        oldEnabled=(Boolean)gl("glIsEnabled",new Class<?>[]{int.class},3089);
        oldBox=new int[4]; gl("glGetIntegerv",new Class<?>[]{int.class,int[].class},3088,oldBox);
        if (oldEnabled) { left=Math.max(left,oldBox[0]); bottom=Math.max(bottom,oldBox[1]); right=Math.min(right,oldBox[0]+oldBox[2]); top=Math.min(top,oldBox[1]+oldBox[3]); }
        renderSystem("enableScissor",new Class<?>[]{int.class,int.class,int.class,int.class},left,bottom,Math.max(0,right-left),Math.max(0,top-bottom));
        scopes.get().push(bounds);
    }
    static boolean has(Object context,String... names) {
        for (Method method:context.getClass().getMethods()) for (String name:names) if (method.getName().equals(name)) return true;
        return false;
    }
    @Override public void close() {
        scopes.get().pop();
        if (nativeClip) GuiTransforms.invoke(context,new String[]{"disableScissor","method_44380"});
        else if (oldEnabled) renderSystem("enableScissor",new Class<?>[]{int.class,int.class,int.class,int.class},oldBox[0],oldBox[1],oldBox[2],oldBox[3]);
        else renderSystem("disableScissor",new Class<?>[0]);
    }
    public static double[] currentBounds() { return scopes.get().peek(); }
    private static Object gl(String name,Class<?>[] types,Object... args) { return call("org.lwjgl.opengl.GL11",name,types,args); }
    private static void renderSystem(String name,Class<?>[] types,Object... args) { call("com.mojang.blaze3d.systems.RenderSystem",name,types,args); }
    private static Object call(String type,String name,Class<?>[] types,Object... args) {
        try { return Class.forName(type).getMethod(name,types).invoke(null,args); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot update GUI scissor",error); }
    }
}
