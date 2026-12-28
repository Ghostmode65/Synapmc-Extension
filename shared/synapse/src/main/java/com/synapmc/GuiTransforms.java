package com.synapmc;

import java.lang.reflect.*;
import org.joml.Matrix3x2d;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4fc;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** GUI pose operations for matrix-stack and deferred GUI renderers. */
public final class GuiTransforms implements AutoCloseable {
    private final Object pose;
    public GuiTransforms(Object context) {
        Object value=ScriptApiAccess.call(context,new String[]{"pose","getMatrices","method_51448"});
        pose=value==null ? context:value;
        invoke(pose,new String[]{"pushMatrix","pushPose","method_22903"});
    }
    public void translate(double x,double y) {
        if (pose instanceof Matrix3x2f matrix) matrix.translate((float)x,(float)y);
        else invoke(pose,new String[]{"translate","method_22904"},x,y,0d);
    }
    public void translate(double x,double y,double z) { invoke(pose,new String[]{"translate","method_22904"},x,y,z); }
    public void scale(double amount) { invoke(pose,new String[]{"scale","method_22905"},(float)amount,(float)amount,1f); }
    public Matrix4f matrix4() {
        Object entry=invoke(pose,new String[]{"last","peek","method_23760"});
        Object raw=invoke(entry,new String[]{"pose","getPositionMatrix","method_23761"});
        if (raw instanceof Matrix4fc matrix) return new Matrix4f(matrix);
        float[] values=new float[16];
        for (int col=0;col<4;col++) for (int row=0;row<4;row++)
            values[col*4+row]=(float)component(raw,"a"+row+col,"field_"+(21652+row*4+col));
        return new Matrix4f().set(values);
    }
    public void rotate(double degrees,double x,double y) {
        if (degrees==0) return;
        translate(x,y);
        if (pose instanceof Matrix3x2f matrix) matrix.rotate((float)Math.toRadians(degrees));
        else {
            Object quaternion=new Quaternionf().rotateZ((float)Math.toRadians(degrees));
            if (hasQuaternionMethod(pose,quaternion)) invoke(pose,new String[]{"mulPose","multiply","method_22907"},quaternion);
            else {
                try {
                    Object axis=Class.forName("net.minecraft.class_1160").getField("field_20707").get(null);
                    Object old=invoke(axis,new String[]{"method_23214"},(float)degrees);
                    invoke(pose,new String[]{"method_22907"},old);
                } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot rotate legacy GUI pose",error); }
            }
        }
        translate(-x,-y);
    }
    public Matrix3x2d matrix() {
        if (pose instanceof Matrix3x2fc matrix) return new Matrix3x2d(matrix.m00(),matrix.m01(),matrix.m10(),matrix.m11(),matrix.m20(),matrix.m21());
        Object entry=invoke(pose,new String[]{"last","peek","method_23760"});
        Object raw=invoke(entry,new String[]{"pose","getPositionMatrix","method_23761"});
        if (raw instanceof Matrix4fc matrix) return new Matrix3x2d(matrix.m00(),matrix.m01(),matrix.m10(),matrix.m11(),matrix.m30(),matrix.m31());
        // Yarn 1.19 Matrix4f stores rows a00..a33 (field_21652..field_21667).
        Object a00=ScriptApiAccess.field(raw,"a00","field_21652");
        if (a00 instanceof Number number) return new Matrix3x2d(number.doubleValue(),
            component(raw,"a10","field_21656"),component(raw,"a01","field_21653"),
            component(raw,"a11","field_21657"),component(raw,"a03","field_21655"),component(raw,"a13","field_21659"));
        throw new IllegalStateException("Unsupported GUI pose matrix: "+raw);
    }
    @Override public void close() { invoke(pose,new String[]{"popMatrix","popPose","method_22909"}); }
    public boolean usesGuiMatrix() { return pose instanceof Matrix3x2fc; }
    private static double component(Object raw,String named,String intermediary) { return ((Number)ScriptApiAccess.field(raw,named,intermediary)).doubleValue(); }
    private static boolean hasQuaternionMethod(Object pose,Object quaternion) {
        for (Method method:pose.getClass().getMethods()) if (method.getName().equals("method_22907") || method.getName().equals("mulPose"))
            if (method.getParameterCount()==1 && method.getParameterTypes()[0].isInstance(quaternion)) return true;
        return false;
    }
    public static Object invoke(Object owner,String[] names,Object... args) {
        for (String name:names) for (Method method:owner.getClass().getMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount()!=args.length) continue;
            try { return method.invoke(owner,args); }
            catch (IllegalArgumentException ignored) {}
            catch (InvocationTargetException error) { throw new IllegalStateException(name+" failed",error.getCause()); }
            catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
        }
        throw new IllegalStateException("Missing GUI operation "+String.join("/",names)+" on "+owner.getClass());
    }
}
